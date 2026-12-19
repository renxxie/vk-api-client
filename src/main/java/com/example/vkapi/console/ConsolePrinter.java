package com.example.vkapi.console;

import com.example.vkapi.statistics.CityCount;
import com.example.vkapi.statistics.FriendsStatistics;
import com.example.vkapi.statistics.GroupInfo;
import com.example.vkapi.statistics.GroupsStatistics;
import com.example.vkapi.statistics.PostInfo;
import com.example.vkapi.statistics.PostsStatistics;
import com.example.vkapi.statistics.StatisticsReport;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class ConsolePrinter {

  private static final int MAX_POST_TEXT_LENGTH = 60;

  private ConsolePrinter() {}

  public static void print(StatisticsReport report) {
    System.out.println();
    System.out.printf(
        "=== СТАТИСТИКА ПОЛЬЗОВАТЕЛЯ: %s %s (id: %d) ===%n%n",
        report.user().firstName(), report.user().lastName(), report.user().id());

    printFriends(report.statistics().friends());
    printGroups(report.statistics().groups());
    printPosts(report.statistics().posts());
  }

  private static void printFriends(FriendsStatistics friends) {
    System.out.println("[ДРУЗЬЯ]");
    System.out.println("Всего друзей: " + friends.total());

    System.out.println("Топ-5 городов:");
    List<CityCount> topCities = friends.topCities();
    for (int i = 0; i < topCities.size(); i++) {
      CityCount city = topCities.get(i);
      System.out.printf(
          Locale.US,
          "  %d. %s: %d друзей (%.1f%%)%n",
          i + 1,
          city.city(),
          city.count(),
          city.percent());
    }

    System.out.printf(
        Locale.US, "Процент друзей с закрытым профилем: %.1f%%%n", friends.closedProfilesPercent());
    System.out.printf(
        Locale.US,
        "Среднее количество друзей у первых 50 друзей: %.1f%n%n",
        friends.averageFriendsFirst50());
  }

  private static void printGroups(GroupsStatistics groups) {
    System.out.println("[ГРУППЫ]");
    System.out.println("Всего групп: " + groups.total());

    System.out.println("Топ-10 групп по подписчикам:");
    List<GroupInfo> topGroups = groups.top10Groups();
    for (int i = 0; i < topGroups.size(); i++) {
      GroupInfo group = topGroups.get(i);
      System.out.printf(
          Locale.US,
          "  %d. %s (id: %d): %,.0f подписчиков%n",
          i + 1,
          group.name(),
          group.id(),
          (double) group.membersCount());
    }

    System.out.printf(Locale.US, "Средний размер группы: %,.1f участников%n", groups.averageSize());
    System.out.println("Самая маленькая группа: " + describeGroup(groups.smallestGroup()));
    System.out.println("Самая большая группа: " + describeGroup(groups.largestGroup()));
    System.out.println();
  }

  private static void printPosts(PostsStatistics posts) {
    System.out.println("[ПОСТЫ]");
    System.out.println("Всего постов: " + posts.total());
    System.out.printf(
        Locale.US, "Средняя активность: %.1f реакций на пост%n", posts.averageActivity());

    System.out.println("Топ-3 поста:");
    List<PostInfo> topPosts = posts.top3Posts();
    for (int i = 0; i < topPosts.size(); i++) {
      PostInfo post = topPosts.get(i);
      System.out.printf(
          Locale.US,
          "  %d. \"%s\" (%d лайка, %d репостов, %d комментариев)%n",
          i + 1,
          shorten(post.text()),
          post.likes(),
          post.reposts(),
          post.comments());
    }

    System.out.printf(
        Locale.US, "Средняя длина текста: %.1f символов%n", posts.averageTextLength());

    String postTypes =
        posts.postTypes().entrySet().stream()
            .map(entry -> entry.getKey() + ": " + entry.getValue())
            .collect(Collectors.joining(", "));
    System.out.println("Распределение по типам: " + postTypes);
    System.out.println();
  }

  private static String describeGroup(GroupInfo group) {
    if (group == null) {
      return "нет данных";
    }
    return String.format(
        Locale.US,
        "%s (id: %d) - %,.0f участников",
        group.name(),
        group.id(),
        (double) group.membersCount());
  }

  private static String shorten(String text) {
    if (text == null) {
      return "";
    }
    String singleLine = text.replaceAll("\\s+", " ").trim();
    if (singleLine.length() <= MAX_POST_TEXT_LENGTH) {
      return singleLine;
    }
    return singleLine.substring(0, MAX_POST_TEXT_LENGTH) + "...";
  }
}
