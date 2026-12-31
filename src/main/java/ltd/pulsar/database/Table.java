package ltd.pulsar.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

public class Table {
   private static final String CREATE_TABLE_QUERY = "CREATE TABLE IF NOT EXISTS {table_name} ({columns_with_data_types}, PRIMARY KEY ({primary_key}));";
   public static final String DELETE_TABLE_QUERY = "DROP TABLE IF EXISTS {table_name};";
   private static final String INSERT_RECORD_QUERY = "INSERT INTO {table_name} ({columns}) VALUES ({values});";
   private static final String UPDATE_RECORD_QUERY = "UPDATE {table_name} SET {columns_with_values} WHERE `{primary_key}`='{primary_key_value}';";
   private static final String SEARCH_RECORD_QUERY = "SELECT * FROM {table_name} WHERE {column_to_search_name}=?;";
   private static final String GET_RECORD_QUERY = "SELECT * FROM {table_name} WHERE `{primary_field_name}`=?;";
   private static final String DELETE_RECORD_QUERY = "DELETE FROM {table_name} WHERE `{primary_field_name}`=?;";
   private static final String TOP_N_RECORD_QUERY = "SELECT {return_column_name}, {sort_column_name} FROM {table_name} ORDER BY {sort_column_name} DESC LIMIT {n};";
   private final DataSource dataSource;
   private final String name;
   private final Record masterRecord;
   private final Field primaryKey;

   public Table(DataSource dataSource, String name, Record masterRecord) {
      this.dataSource = dataSource;
      this.name = name;
      this.masterRecord = masterRecord;
      this.primaryKey = masterRecord.getFields().get(0);
      String createTableQuery = "CREATE TABLE IF NOT EXISTS {table_name} ({columns_with_data_types}, PRIMARY KEY ({primary_key}));"
         .replace("{table_name}", this.getName())
         .replace("{columns_with_data_types}", this.formatFieldNamesWithDataTypes(masterRecord))
         .replace("{primary_key}", this.primaryKey.getName());

      try {
         Connection connection = dataSource.getConnection();

         try {
            PreparedStatement statement = connection.prepareStatement(createTableQuery);

            try {
               statement.executeUpdate();
            } catch (Throwable var11) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var12) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var9) {
                  var12.addSuppressed(var9);
               }
            }

            throw var12;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (SQLException exception) {
         exception.printStackTrace();
      }
   }

   public void insertRecord(Field... fields) {
      if (!fields[0].getName().equals(this.primaryKey.getName())) {
         System.out.printf("[Database] Failed to insert record; primary key %s does not match table key\n", fields[0].getName());
      } else {
         Record record = new Record();

         for (Field field : fields) {
            record.addOrUpdateData(field.getName(), field.getDataType(), field.getValue());
         }

         this.insertRecord(record);
      }
   }

   public void insertRecord(Record recordToInsert) {
      if (this.getRecord(recordToInsert.getFields().get(0)) != null) {
         System.out.printf("[Database] Failed to perform action with record %s; already present in database\n", recordToInsert.getFields().get(0).getName());
      } else {
         String columns = String.join(", ", this.recordFieldsToList(recordToInsert, true));
         String values = String.join(", ", this.recordFieldsToList(recordToInsert, false));
         String insertRecordQuery = "INSERT INTO {table_name} ({columns}) VALUES ({values});"
            .replace("{table_name}", this.getName())
            .replace("{columns}", columns)
            .replace("{values}", values);

         try {
            Connection connection = this.dataSource.getConnection();

            try {
               PreparedStatement statement = connection.prepareStatement(insertRecordQuery);

               try {
                  for (int i = 0; i < recordToInsert.getFields().size(); i++) {
                     Field field = recordToInsert.getFields().get(i);
                     this.setStatementParameterToType(statement, i + 1, field);
                  }

                  statement.executeUpdate();
               } catch (Throwable var11) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }
                  }

                  throw var11;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (Throwable var12) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var9) {
                     var12.addSuppressed(var9);
                  }
               }

               throw var12;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException exception) {
            exception.printStackTrace();
         }
      }
   }

   public void updateRecord(Field keyOfRecordToUpdate, Field... fields) {
      if (!this.containsPrimaryKey(fields)) {
         String updateQuery = "UPDATE {table_name} SET {columns_with_values} WHERE `{primary_key}`='{primary_key_value}';"
            .replace("{table_name}", this.getName())
            .replace("{columns_with_values}", this.formatFieldNamesWithValues(fields))
            .replace("{primary_key}", this.primaryKey.getName())
            .replace("{primary_key_value}", keyOfRecordToUpdate.getValue().toString());

         try {
            Connection connection = this.dataSource.getConnection();

            try {
               PreparedStatement statement = connection.prepareStatement(updateQuery);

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
      } else {
         Record newUpdatedRecord = this.getRecord(keyOfRecordToUpdate);

         for (Field field : fields) {
            newUpdatedRecord.addOrUpdateData(field.getName(), field.getDataType(), field.getValue());
         }

         this.deleteRecord(keyOfRecordToUpdate);
         this.insertRecord(newUpdatedRecord);
      }
   }

   public void updateRecord(Record record) {
      Field keyOfRecordToUpdate = record.getFields().get(0);
      List<Field> fieldsWithoutKey = record.getFieldsWithoutPrimaryKey();
      this.updateRecord(keyOfRecordToUpdate, fieldsWithoutKey.toArray(new Field[0]));
   }

   public void updateOrInsertRecord(Record record) {
      if (this.getRecord(record.getFields().get(0)) == null) {
         this.insertRecord(record);
      } else {
         this.updateRecord(record);
      }
   }

   public List<Record> searchRecords(Field fieldToSearchFor) {
      List<Record> matchingRecords = new ArrayList<>();
      if (fieldToSearchFor.getName().equals(this.getPrimaryKey().getName())) {
         System.out.println("[DATABASE] Primary key search detected. Should use getRecord instead.");
         return matchingRecords;
      }

      String searchQuery = "SELECT * FROM {table_name} WHERE {column_to_search_name}=?;"
         .replace("{table_name}", this.getName())
         .replace("{column_to_search_name}", fieldToSearchFor.getName());

      try {
         Connection connection = this.dataSource.getConnection();

         try {
            PreparedStatement statement = connection.prepareStatement(searchQuery);

            try {
               this.setStatementParameterToType(statement, 1, fieldToSearchFor);
               ResultSet resultSet = statement.executeQuery();

               while (resultSet.next()) {
                  Record recordResult = new Record();

                  for (int i = 0; i < this.masterRecord.getFields().size(); i++) {
                     Field field = this.masterRecord.getFields().get(i);
                     recordResult.addOrUpdateData(field.getName(), field.getDataType(), this.setObjectType(field, resultSet));
                  }

                  matchingRecords.add(recordResult);
               }
            } catch (Throwable var12) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var11) {
                     var12.addSuppressed(var11);
                  }
               }

               throw var12;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var13) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var10) {
                  var13.addSuppressed(var10);
               }
            }

            throw var13;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (SQLException exception) {
         exception.printStackTrace();
      }

      return matchingRecords;
   }

   public Record getRecord(Field keyToRecord) {
      if (!this.verifyPrimaryKey(this, keyToRecord)) {
         return null;
      }

      String getRecordQuery = "SELECT * FROM {table_name} WHERE `{primary_field_name}`=?;"
         .replace("{table_name}", this.getName())
         .replace("{primary_field_name}", keyToRecord.getName());

      try {
         Connection connection = this.dataSource.getConnection();

         Record var14;
         label100: {
            try {
               PreparedStatement statement;
               label91: {
                  statement = connection.prepareStatement(getRecordQuery);

                  try {
                     this.setStatementParameterToType(statement, 1, keyToRecord);
                     ResultSet resultSet = statement.executeQuery();
                     Record recordToReturn = new Record();
                     if (!resultSet.next()) {
                        break label91;
                     }

                     for (int i = 0; i < this.masterRecord.getFields().size(); i++) {
                        Field field = this.masterRecord.getFields().get(i);
                        recordToReturn.addOrUpdateData(field.getName(), field.getDataType(), this.setObjectType(field, resultSet));
                     }

                     var14 = recordToReturn;
                  } catch (Throwable var11) {
                     if (statement != null) {
                        try {
                           statement.close();
                        } catch (Throwable var10) {
                           var11.addSuppressed(var10);
                        }
                     }

                     throw var11;
                  }

                  if (statement != null) {
                     statement.close();
                  }
                  break label100;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (Throwable var12) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var9) {
                     var12.addSuppressed(var9);
                  }
               }

               throw var12;
            }

            if (connection != null) {
               connection.close();
            }

            return null;
         }

         if (connection != null) {
            connection.close();
         }

         return var14;
      } catch (SQLException exception) {
         exception.printStackTrace();
         return null;
      }
   }

   public void deleteRecord(Field keyOfRecordToDelete) {
      if (this.verifyPrimaryKey(this, keyOfRecordToDelete)) {
         String deletionQuery = "DELETE FROM {table_name} WHERE `{primary_field_name}`=?;"
            .replace("{table_name}", this.getName())
            .replace("{primary_field_name}", keyOfRecordToDelete.getName());

         try {
            Connection connection = this.dataSource.getConnection();

            try {
               PreparedStatement statement = connection.prepareStatement(deletionQuery);

               try {
                  this.setStatementParameterToType(statement, 1, keyOfRecordToDelete);
                  statement.executeUpdate();
               } catch (Throwable var9) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                     }
                  }

                  throw var9;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (Throwable var10) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var7) {
                     var10.addSuppressed(var7);
                  }
               }

               throw var10;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException exception) {
            exception.printStackTrace();
         }
      }
   }

   public List<TopEntry> getTopN(Field sortField, Field returnField, int n) {
      String topNQuery = "SELECT {return_column_name}, {sort_column_name} FROM {table_name} ORDER BY {sort_column_name} DESC LIMIT {n};"
         .replace("{table_name}", this.getName())
         .replace("{return_column_name}", returnField.getName())
         .replace("{sort_column_name}", sortField.getName())
         .replace("{n}", String.valueOf(n));
      List<TopEntry> topNResults = new ArrayList<>();

      try {
         Connection connection = this.dataSource.getConnection();

         try {
            PreparedStatement statement = connection.prepareStatement(topNQuery);

            try {
               ResultSet resultSet = statement.executeQuery();

               while (resultSet.next()) {
                  topNResults.add(new TopEntry(resultSet.getString(returnField.getName()), resultSet.getInt(sortField.getName())));
               }
            } catch (Throwable var12) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var11) {
                     var12.addSuppressed(var11);
                  }
               }

               throw var12;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var13) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var10) {
                  var13.addSuppressed(var10);
               }
            }

            throw var13;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (SQLException exception) {
         exception.printStackTrace();
      }

      return topNResults;
   }

   private List<String> recordFieldsToList(Record record, boolean fieldNames) {
      List<String> fields = new ArrayList<>();

      for (Field field : record.getFields()) {
         fields.add(fieldNames ? field.getName() : "?");
      }

      return fields;
   }

   private String formatFieldNamesWithDataTypes(Record record) {
      String result = "";

      for (Field field : record.getFields()) {
         result = result + String.format(", %s %s", field.getName(), field.getSQLDataType());
         if (field.getDataType() == DataType.FIXED_STRING || field.getDataType() == DataType.STRING) {
            result = result + String.format("(%d)", field.getLimit());
         }
      }

      return result.length() > 0 ? result.substring(2) : result;
   }

   private String formatFieldNamesWithValues(Field... fields) {
      StringBuilder result = new StringBuilder();

      for (Field field : fields) {
         String valueStr;
         if (field.getDataType() == DataType.STRING) {
            valueStr = "'" + field.getValue().toString().replace("'", "''") + "'";
         } else {
            valueStr = field.getValue().toString();
         }

         result.append(", ").append(field.getName()).append("=").append(valueStr);
      }

      return result.length() > 0 ? result.substring(2) : result.toString();
   }

   private Object setObjectType(Field field, ResultSet resultSet) throws SQLException {
      DataType dataType = field.getDataType();
      String fieldName = field.getName();
      Object data = null;
      if (dataType == DataType.STRING || dataType == DataType.FIXED_STRING) {
         data = resultSet.getString(fieldName);
      } else if (dataType == DataType.INTEGER) {
         data = resultSet.getInt(fieldName);
      } else if (dataType == DataType.FLOAT) {
         data = resultSet.getFloat(fieldName);
      }

      return data;
   }

   private void setStatementParameterToType(PreparedStatement statement, int parameterIndex, Field field) throws SQLException {
      DataType dataType = field.getDataType();
      String valueAsString = field.getValue().toString();
      if (dataType == DataType.STRING || dataType == DataType.FIXED_STRING) {
         statement.setString(parameterIndex, valueAsString);
      } else if (dataType == DataType.INTEGER) {
         statement.setInt(parameterIndex, Integer.parseInt(valueAsString));
      } else if (dataType == DataType.FLOAT) {
         statement.setFloat(parameterIndex, Float.parseFloat(valueAsString));
      }
   }

   private boolean verifyPrimaryKey(Table table, Field keyToValidate) {
      if (!keyToValidate.getName().equals(table.getPrimaryKey().getName())) {
         System.out.printf("[Database] Failed to perform action with key %s; did not match table primary key\n", keyToValidate.getName());
         return false;
      } else {
         return true;
      }
   }

   private boolean containsPrimaryKey(Field... fields) {
      for (Field field : fields) {
         if (field.getName().equals(this.primaryKey.getName())) {
            return true;
         }
      }

      return false;
   }

   public String getName() {
      return this.name;
   }

   public Field getPrimaryKey() {
      return this.primaryKey;
   }
}
