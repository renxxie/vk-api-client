package com.example.vkapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.vkapi.dto.City;
import com.example.vkapi.dto.Counters;
import com.example.vkapi.dto.Friend;
import com.example.vkapi.dto.Group;
import com.example.vkapi.export.CsvExporter;
import com.example.vkapi.export.JsonExporter;
import com.example.vkapi.statistics.StatisticsReport;
import com.example.vkapi.statistics.StatisticsService;
import com.example.vkapi.statistics.UserInfo;
import com.example.vkapi.statistics.UserStatistics;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExportTest {

  @TempDir Path tempDir;

  private final StatisticsService statisticsService = new StatisticsService();

  @Test
  void jsonExportCreatesFileWithExpectedStructure() throws Exception {
    UserStatistics statistics =
        statisticsService.calculateStatistics(
            List.of(
                new Friend(1, "Петр", "Петров", new City(1, "Москва"), false, new Counters(456))),
            List.of(new Group(10, "Группа", "group", 1000, 0)),
            List.of());
    StatisticsReport report =
        new StatisticsReport(
            new UserInfo(12345, "Иван", "Иванов"), statistics, "2025-10-13T14:23:45");

    Path file = JsonExporter.export(report, tempDir.toString(), "20251013_142345");

    assertEquals("statistics_12345_20251013_142345.json", file.getFileName().toString());
    String json = Files.readString(file, StandardCharsets.UTF_8);
    assertTrue(json.contains("\"first_name\": \"Иван\""));
    assertTrue(json.contains("\"generated_at\": \"2025-10-13T14:23:45\""));
    assertTrue(json.contains("\"top_cities\""));
    assertTrue(json.contains("\"closed_profiles_percent\""));
    assertTrue(json.contains("\"top10_groups\""));
    assertTrue(json.contains("\"post_types\""));
  }

  @Test
  void csvExportWritesFriendsAndGroups() throws Exception {
    List<Friend> friends =
        List.of(
            new Friend(123, "Петр", "Петров", new City(1, "Москва"), false, new Counters(456)),
            new Friend(456, "Анна", "Сидорова", null, false, null));
    List<Group> groups = List.of(new Group(10, "Группа, с запятой", "group", 1000, 0));

    Path friendsFile =
        CsvExporter.exportFriends(friends, tempDir.toString(), 12345, "20251013_142345");
    Path groupsFile =
        CsvExporter.exportGroups(groups, tempDir.toString(), 12345, "20251013_142345");

    List<String> friendLines = Files.readAllLines(friendsFile, StandardCharsets.UTF_8);
    assertEquals("ID,FirstName,LastName,City,FriendsCount", friendLines.get(0));
    assertEquals("123,Петр,Петров,Москва,456", friendLines.get(1));
    assertEquals("456,Анна,Сидорова,,0", friendLines.get(2));

    List<String> groupLines = Files.readAllLines(groupsFile, StandardCharsets.UTF_8);
    assertEquals("ID,Name,MembersCount", groupLines.get(0));
    assertEquals("10,\"Группа, с запятой\",1000", groupLines.get(1));
  }
}
