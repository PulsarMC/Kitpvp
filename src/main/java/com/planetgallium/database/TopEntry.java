package com.planetgallium.database;

public class TopEntry implements Comparable<TopEntry> {
   private final String identifier;
   private int value;

   public TopEntry(String identifier, int value) {
      this.identifier = identifier;
      this.value = value;
   }

   public int compareTo(TopEntry otherEntry) {
      if (this.getValue() < otherEntry.getValue()) {
         return 1;
      } else {
         return this.getValue() > otherEntry.getValue() ? -1 : 0;
      }
   }

   public void setValue(int newValue) {
      this.value = newValue;
   }

   public String getIdentifier() {
      return this.identifier;
   }

   public int getValue() {
      return this.value;
   }
}
