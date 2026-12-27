package com.planetgallium.kitpvp.game;

import com.planetgallium.database.TopEntry;
import java.util.Collections;
import java.util.List;

public class Leaderboard {
   private final String name;
   private final List<TopEntry> rankings;
   private final int maxSize;

   public Leaderboard(String name, List<TopEntry> initialRankings, int maxSize) {
      this.name = name;
      this.rankings = initialRankings;
      this.maxSize = maxSize;
   }

   public void updateRankings(TopEntry playerEntry) {
      if (this.rankingsContainPlayer(playerEntry.getIdentifier())) {
         this.updatePlayerEntryInRanking(playerEntry);
      } else if (this.rankings.size() < this.maxSize || playerEntry.getValue() > this.rankings.get(this.rankings.size() - 1).getValue()) {
         if (this.rankings.size() == this.maxSize) {
            this.rankings.remove(this.rankings.size() - 1);
         }

         this.rankings.add(playerEntry);
      }

      this.sortRankings();
   }

   public TopEntry getNRanking(int n) {
      return n <= this.rankings.size() && n >= 1 ? this.rankings.get(n - 1) : new TopEntry("N / A", 0);
   }

   private boolean rankingsContainPlayer(String username) {
      for (TopEntry entry : this.rankings) {
         if (entry.getIdentifier().equals(username)) {
            return true;
         }
      }

      return false;
   }

   private void updatePlayerEntryInRanking(TopEntry updatedEntry) {
      for (TopEntry entry : this.rankings) {
         if (entry.getIdentifier().equals(updatedEntry.getIdentifier())) {
            entry.setValue(updatedEntry.getValue());
            return;
         }
      }
   }

   public void sortRankings() {
      Collections.sort(this.rankings);
   }

   public String getName() {
      return this.name;
   }
}
