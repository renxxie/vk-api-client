package com.example.vkapi.export;

import com.example.vkapi.dto.Friend;
import com.example.vkapi.dto.Group;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CsvExporter {

  private CsvExporter() {}

  public static Path exportFriends(
      List<Friend> friends, String outputDir, long userId, String timestamp) throws IOException {
    Path directory = Path.of(outputDir);
    Files.createDirectories(directory);

    StringBuilder csv = new StringBuilder("ID,FirstName,LastName,City,FriendsCount\n");
    for (Friend friend : friends) {
      String city = friend.city() == null ? "" : friend.city().title();
      int friendsCount =
          friend.counters() == null || friend.counters().friends() == null
              ? 0
              : friend.counters().friends();

      csv.append(friend.id())
          .append(',')
          .append(escape(friend.firstName()))
          .append(',')
          .append(escape(friend.lastName()))
          .append(',')
          .append(escape(city))
          .append(',')
          .append(friendsCount)
          .append('\n');
    }

    Path file = directory.resolve("friends_" + userId + "_" + timestamp + ".csv");
    Files.writeString(file, csv.toString(), StandardCharsets.UTF_8);
    return file;
  }

  public static Path exportGroups(
      List<Group> groups, String outputDir, long userId, String timestamp) throws IOException {
    Path directory = Path.of(outputDir);
    Files.createDirectories(directory);

    StringBuilder csv = new StringBuilder("ID,Name,MembersCount\n");
    for (Group group : groups) {
      int membersCount = group.membersCount() == null ? 0 : group.membersCount();
      csv.append(group.id())
          .append(',')
          .append(escape(group.name()))
          .append(',')
          .append(membersCount)
          .append('\n');
    }

    Path file = directory.resolve("groups_" + userId + "_" + timestamp + ".csv");
    Files.writeString(file, csv.toString(), StandardCharsets.UTF_8);
    return file;
  }

  private static String escape(String value) {
    if (value == null) {
      return "";
    }
    if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
      return "\"" + value.replace("\"", "\"\"") + "\"";
    }
    return value;
  }
}
