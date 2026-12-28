package ltd.pulsar.kitpvp.util;

public class Cooldown {
   private int days;
   private int hours;
   private int minutes;
   private int seconds;

   public Cooldown(int days, int hours, int minutes, int seconds) {
      this.days = days;
      this.hours = hours;
      this.minutes = minutes;
      this.seconds = seconds;
   }

   public Cooldown(int seconds) {
      if (seconds / 86400 > 0) {
         this.days = seconds / 86400;
         seconds -= this.days * 86400;
      }

      if (seconds / 3600 > 0) {
         this.hours = seconds / 3600;
         seconds -= this.hours * 3600;
      }

      if (seconds / 60 > 0) {
         this.minutes = seconds / 60;
         seconds -= this.minutes * 60;
      }

      if (seconds > 0) {
         this.seconds = seconds;
      }
   }

   public Cooldown(String formattedCooldown) {
      String[] units = formattedCooldown.split(":");

      for (int i = 0; i < units.length; i++) {
         String unit = units[i].trim().toUpperCase();
         if (unit.endsWith("D")) {
            this.days = Integer.parseInt(unit.substring(0, unit.length() - 1));
         } else if (unit.endsWith("H")) {
            this.hours = Integer.parseInt(unit.substring(0, unit.length() - 1));
         } else if (unit.endsWith("M")) {
            this.minutes = Integer.parseInt(unit.substring(0, unit.length() - 1));
         } else if (unit.endsWith("S")) {
            this.seconds = Integer.parseInt(unit.substring(0, unit.length() - 1));
         }
      }
   }

   public String formatted(boolean condensed) {
      if (condensed) {
         String condensedCooldown = "";
         if (this.getDays() != 0) {
            condensedCooldown = condensedCooldown + this.getDays() + "D:";
         }

         if (this.getHours() != 0) {
            condensedCooldown = condensedCooldown + this.getHours() + "H:";
         }

         if (this.getMinutes() != 0) {
            condensedCooldown = condensedCooldown + this.getMinutes() + "M:";
         }

         if (this.getSeconds() != 0) {
            condensedCooldown = condensedCooldown + this.getSeconds() + "S:";
         }

         if (condensedCooldown.endsWith(":")) {
            condensedCooldown = condensedCooldown.substring(0, condensedCooldown.length() - 1);
         } else if (condensedCooldown.equals("")) {
            condensedCooldown = null;
         }

         return condensedCooldown;
      } else {
         String longCooldown = "";
         if (this.getDays() != 0) {
            longCooldown = longCooldown + this.getDays() + " days ";
         }

         if (this.getHours() != 0) {
            longCooldown = longCooldown + this.getHours() + " hours ";
         }

         if (this.getMinutes() != 0) {
            longCooldown = longCooldown + this.getMinutes() + " minutes ";
         }

         if (this.getSeconds() != 0) {
            longCooldown = longCooldown + this.getSeconds() + " seconds";
         }

         if (longCooldown.length() > 0 && longCooldown.charAt(longCooldown.length() - 1) == ' ') {
            longCooldown = longCooldown.substring(0, longCooldown.length() - 1);
         }

         return longCooldown;
      }
   }

   public int toSeconds() {
      int daysToSeconds = this.days * 86400;
      int hoursToSeconds = this.hours * 3600;
      int minutesToSeconds = this.minutes * 60;
      return daysToSeconds + hoursToSeconds + minutesToSeconds + this.seconds;
   }

   public int getDays() {
      return this.days;
   }

   public int getHours() {
      return this.hours;
   }

   public int getMinutes() {
      return this.minutes;
   }

   public int getSeconds() {
      return this.seconds;
   }
}
