package com.planetgallium.kitpvp.util;

import com.google.common.base.Preconditions;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.Objects;
import java.util.function.BiConsumer;
import javax.annotation.Nonnull;
import javax.net.ssl.HttpsURLConnection;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class Updater {
   private static final String SPIGOT_URL = "https://api.spigotmc.org/legacy/update.php?resource=%d";
   private final JavaPlugin javaPlugin;
   private String currentVersion;
   private int resourceId = -1;
   private BiConsumer<Updater.VersionResponse, String> versionResponse;

   private Updater(@Nonnull JavaPlugin javaPlugin) {
      this.javaPlugin = Objects.requireNonNull(javaPlugin, "javaPlugin");
      this.currentVersion = javaPlugin.getDescription().getVersion();
   }

   public static Updater of(@Nonnull JavaPlugin javaPlugin) {
      return new Updater(javaPlugin);
   }

   public Updater currentVersion(@Nonnull String currentVersion) {
      this.currentVersion = currentVersion;
      return this;
   }

   public Updater resourceId(int resourceId) {
      this.resourceId = resourceId;
      return this;
   }

   public Updater handleResponse(@Nonnull BiConsumer<Updater.VersionResponse, String> versionResponse) {
      this.versionResponse = versionResponse;
      return this;
   }

   public void check() {
      Objects.requireNonNull(this.javaPlugin, "javaPlugin");
      Objects.requireNonNull(this.currentVersion, "currentVersion");
      Preconditions.checkState(this.resourceId != -1, "resource id not set");
      Objects.requireNonNull(this.versionResponse, "versionResponse");
      Bukkit.getScheduler()
         .runTaskAsynchronously(
            this.javaPlugin,
            () -> {
               try {
                  HttpURLConnection httpURLConnection = (HttpsURLConnection)new URL(
                        String.format("https://api.spigotmc.org/legacy/update.php?resource=%d", this.resourceId)
                     )
                     .openConnection();
                  httpURLConnection.setRequestMethod("GET");
                  httpURLConnection.setRequestProperty("User-Agent", "Mozilla/5.0");
                  String fetchedVersion = com.google.common.io.Resources.toString(httpURLConnection.getURL(), Charset.defaultCharset());
                  boolean latestVersion = fetchedVersion.equalsIgnoreCase(this.currentVersion);
                  Bukkit.getScheduler()
                     .runTask(
                        this.javaPlugin,
                        () -> this.versionResponse
                           .accept(
                              latestVersion ? Updater.VersionResponse.LATEST : Updater.VersionResponse.FOUND_NEW,
                              latestVersion ? this.currentVersion : fetchedVersion
                           )
                     );
               } catch (IOException exception) {
                  exception.printStackTrace();
                  Bukkit.getScheduler().runTask(this.javaPlugin, () -> this.versionResponse.accept(Updater.VersionResponse.UNAVAILABLE, null));
               }
            }
         );
   }

   public enum VersionResponse {
      LATEST,
      FOUND_NEW,
      UNAVAILABLE;
   }
}
