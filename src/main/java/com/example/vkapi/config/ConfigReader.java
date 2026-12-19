package com.example.vkapi.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ConfigReader {

  private static final Properties PROPERTIES = loadProperties();

  private ConfigReader() {}

  private static Properties loadProperties() {
    String configPath = System.getProperty("vk.config", "config.properties");
    Path file = Path.of(configPath);

    try (InputStream input = openConfigStream(file)) {
      if (input == null) {
        throw new IllegalStateException(
            "config.properties not found. Copy src/main/resources/config.properties.example to"
                + " config.properties");
      }
      Properties properties = new Properties();
      // Properties.load(InputStream) читает в ISO-8859-1, поэтому нужен UTF-8 Reader
      try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
        properties.load(reader);
      }
      return properties;
    } catch (IOException e) {
      throw new RuntimeException("Failed to load config", e);
    }
  }

  private static InputStream openConfigStream(Path file) throws IOException {
    if (Files.exists(file)) {
      return Files.newInputStream(file);
    }
    return ConfigReader.class.getClassLoader().getResourceAsStream("config.properties");
  }

  public static String getToken() {
    return PROPERTIES.getProperty("vk.api.token", "").trim();
  }

  public static String getApiVersion() {
    return PROPERTIES.getProperty("vk.api.version", "5.199").trim();
  }

  public static String getBaseUrl() {
    return PROPERTIES.getProperty("vk.api.base.url", "https://api.vk.com/method/").trim();
  }

  public static String getCity() {
    return PROPERTIES.getProperty("vk.city", "Томск").trim();
  }

  public static int getMinUsersCount() {
    return getInt("vk.users.min.count", 5000);
  }

  public static int getUsersPageSize() {
    return getInt("vk.users.page.size", 500);
  }

  public static int getFriendsPageSize() {
    return getInt("vk.friends.page.size", 500);
  }

  public static int getGroupsPageSize() {
    return getInt("vk.groups.page.size", 500);
  }

  public static int getPostsCount() {
    return getInt("vk.posts.count", 100);
  }

  public static long getRequestDelayMs() {
    return getInt("vk.request.delay.ms", 350);
  }

  public static int getTimeoutSeconds() {
    return getInt("vk.api.timeout.seconds", 30);
  }

  public static String getOutputDir() {
    return PROPERTIES.getProperty("output.dir", "output").trim();
  }

  public static String getLogFile() {
    return PROPERTIES.getProperty("log.file", "logs/vk-api-client.log").trim();
  }

  private static int getInt(String key, int defaultValue) {
    String value = PROPERTIES.getProperty(key);
    if (value == null || value.isBlank()) {
      return defaultValue;
    }
    return Integer.parseInt(value.trim());
  }
}
