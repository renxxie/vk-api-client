package com.example.vkapi.export;

import com.example.vkapi.statistics.StatisticsReport;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class JsonExporter {

  private static final Gson GSON =
      new GsonBuilder()
          .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
          .setPrettyPrinting()
          .serializeNulls()
          .create();

  private JsonExporter() {}

  public static Path export(StatisticsReport report, String outputDir, String timestamp)
      throws IOException {
    Path directory = Path.of(outputDir);
    Files.createDirectories(directory);

    long userId = report.user().id();
    Path file = directory.resolve("statistics_" + userId + "_" + timestamp + ".json");
    Files.writeString(file, GSON.toJson(report), StandardCharsets.UTF_8);
    return file;
  }
}
