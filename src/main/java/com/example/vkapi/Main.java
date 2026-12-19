package com.example.vkapi;

import com.example.vkapi.api.VkApiClient;
import com.example.vkapi.api.VkApiException;
import com.example.vkapi.api.VkApiService;
import com.example.vkapi.config.ConfigReader;
import com.example.vkapi.config.LoggingConfig;
import com.example.vkapi.console.ConsolePrinter;
import com.example.vkapi.dto.City;
import com.example.vkapi.dto.Friend;
import com.example.vkapi.dto.Group;
import com.example.vkapi.dto.Post;
import com.example.vkapi.dto.UserSearchResult;
import com.example.vkapi.export.CsvExporter;
import com.example.vkapi.export.JsonExporter;
import com.example.vkapi.statistics.StatisticsReport;
import com.example.vkapi.statistics.StatisticsService;
import com.example.vkapi.statistics.UserInfo;
import com.example.vkapi.statistics.UserStatistics;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Main {

  private static final Logger LOG = Logger.getLogger(Main.class.getName());
  private static final DateTimeFormatter FILE_TIMESTAMP_FORMAT =
      DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

  public static void main(String[] args) {
    LoggingConfig.setup(ConfigReader.getLogFile());
    try {
      run();
    } catch (VkApiException e) {
      LOG.log(Level.SEVERE, "VK API error: " + e.getMessage(), e);
      System.err.println("Ошибка VK API: " + e.getMessage());
      System.exit(1);
    } catch (Exception e) {
      LOG.log(Level.SEVERE, "Application error: " + e.getMessage(), e);
      System.err.println("Ошибка: " + e.getMessage());
      System.exit(1);
    }
  }

  private static void run() throws Exception {
    validateToken(ConfigReader.getToken());

    VkApiClient client = new VkApiClient();
    VkApiService vkApi = new VkApiService(client);
    StatisticsService statisticsService = new StatisticsService();

    City city = vkApi.findCity(ConfigReader.getCity());
    List<UserSearchResult> users =
        vkApi.getUsersFromCity(city.id(), ConfigReader.getMinUsersCount());
    LOG.info("Collected users from " + city.title() + ": " + users.size());
    List<UserSearchResult> usersWithFriendsCounts = vkApi.enrichUsersWithFriendsCounts(users);

    UserSearchResult targetUser =
        statisticsService.selectUserWithMostFriends(usersWithFriendsCounts);
    LOG.info(
        "Selected user: "
            + targetUser.firstName()
            + " "
            + targetUser.lastName()
            + " (id: "
            + targetUser.id()
            + ")");

    List<Friend> friends = vkApi.enrichFriendsWithCounts(vkApi.getFriends(targetUser.id()), 50);
    List<Group> groups = vkApi.getGroups(targetUser.id());
    List<Post> posts = vkApi.getWallPosts(targetUser.id(), ConfigReader.getPostsCount());

    UserStatistics statistics = statisticsService.calculateStatistics(friends, groups, posts);
    LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    StatisticsReport report =
        new StatisticsReport(
            new UserInfo(targetUser.id(), targetUser.firstName(), targetUser.lastName()),
            statistics,
            now.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

    ConsolePrinter.print(report);

    String timestamp = now.format(FILE_TIMESTAMP_FORMAT);
    String outputDir = ConfigReader.getOutputDir();
    Path jsonFile = JsonExporter.export(report, outputDir, timestamp);
    Path friendsCsv = CsvExporter.exportFriends(friends, outputDir, targetUser.id(), timestamp);
    Path groupsCsv = CsvExporter.exportGroups(groups, outputDir, targetUser.id(), timestamp);

    LOG.info("Statistics exported to: " + jsonFile);
    LOG.info("Friends exported to: " + friendsCsv);
    LOG.info("Groups exported to: " + groupsCsv);
    System.out.println("JSON сохранён: " + jsonFile);
    System.out.println("CSV друзей сохранён: " + friendsCsv);
    System.out.println("CSV групп сохранён: " + groupsCsv);
  }

  private static void validateToken(String token) {
    if (token == null || token.isBlank() || token.contains("INSERT TOKEN")) {
      throw new IllegalStateException(
          "Укажите vk.api.token в config.properties (скопируйте config.properties.example)");
    }
  }
}
