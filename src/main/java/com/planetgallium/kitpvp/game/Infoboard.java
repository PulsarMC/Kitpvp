package com.planetgallium.kitpvp.game;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public class Infoboard {
   private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.builder()
      .character('&')
      .hexColors()
      .useUnusualXRepeatedCharacterHexFormat()
      .build();

   private final List<Component> list = new ArrayList<>();
   private final Scoreboard scoreBoard;
   private final Objective objective;
   private int lastSentCount = -1;

   public Infoboard(Scoreboard scoreboard2, String title) {
      this.scoreBoard = scoreboard2;
      Component titleComponent = deserialize(title);
      this.objective = this.getOrCreateObjective(titleComponent);
      this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
   }

   public void add(String input) {
      this.list.add(deserialize(input));
   }

   public void clear() {
      this.list.clear();
   }

   public void remove(int index) {
      String name = this.getNameForIndex(index);
      this.scoreBoard.resetScores(name);
      Team team = this.getOrCreateTeam(this.getTeamName(index), index);
      team.unregister();
   }

   public void update(Player player) {
      player.setScoreboard(this.scoreBoard);

      for (int sentCount = 0; sentCount < this.list.size(); sentCount++) {
         Team team = this.getOrCreateTeam(this.getTeamName(sentCount), sentCount);
         Component line = this.list.get(this.list.size() - sentCount - 1);
         team.prefix(line);
         team.suffix(Component.empty());
         this.objective.getScore(this.getNameForIndex(sentCount)).setScore(sentCount + 1);
      }

      if (this.lastSentCount != -1) {
         int sentCount = this.list.size();

         for (int i = 0; i < this.lastSentCount - sentCount; i++) {
            this.remove(sentCount + i);
         }
      }

      this.lastSentCount = this.list.size();
   }

   public Team getOrCreateTeam(String team, int i) {
      Team value = this.scoreBoard.getTeam(team);
      if (value == null) {
         value = this.scoreBoard.registerNewTeam(team);
         value.addEntry(this.getNameForIndex(i));
      }

      return value;
   }

   public Objective getOrCreateObjective(Component title) {
      Objective value = this.scoreBoard.getObjective("dummyhubobj");
      if (value == null) {
         value = this.scoreBoard.registerNewObjective("dummyhubobj", Criteria.DUMMY, title);
      } else {
         value.displayName(title);
      }

      return value;
   }

   public String getNameForIndex(int index) {
      return ChatColor.values()[index].toString() + ChatColor.RESET;
   }

   public void hide() {
      this.objective.setDisplaySlot(null);
   }

   private String getTeamName(int index) {
      return "kp_line_" + index;
   }

   private static Component deserialize(String input) {
      if (input == null || input.isEmpty()) {
         return Component.empty();
      }
      return LEGACY_SERIALIZER.deserialize(input.replace('§', '&'));
   }
}
