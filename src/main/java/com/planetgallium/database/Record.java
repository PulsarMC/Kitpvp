package com.planetgallium.database;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Record {
   private final List<Field> fields = new ArrayList<>();

   public Record() {
   }

   public Record(Field... fields) {
      this.fields.addAll(Arrays.asList(fields));
   }

   public void addOrUpdateData(String columnName, DataType dataType, Object data) {
      Field field = new Field(columnName, dataType, data);
      int fieldIndex = this.getFieldIndexByName(columnName);
      if (fieldIndex == -1) {
         this.fields.add(field);
      } else {
         this.fields.set(fieldIndex, field);
      }
   }

   public Object getFieldValue(String fieldName) {
      Field field = this.getFieldByName(fieldName);
      return field != null ? field.getValue() : null;
   }

   private int getFieldIndexByName(String fieldName) {
      for (int i = 0; i < this.fields.size(); i++) {
         if (this.fields.get(i).getName().equals(fieldName)) {
            return i;
         }
      }

      return -1;
   }

   private Field getFieldByName(String fieldName) {
      int fieldIndex = this.getFieldIndexByName(fieldName);
      return fieldIndex != -1 ? this.fields.get(fieldIndex) : null;
   }

   public List<Field> getFields() {
      return this.fields;
   }

   public List<Field> getFieldsWithoutPrimaryKey() {
      return this.fields.subList(1, this.fields.size());
   }
}
