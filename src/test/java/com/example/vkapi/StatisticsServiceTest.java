package com.example.vkapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.vkapi.dto.City;
import com.example.vkapi.dto.Comments;
import com.example.vkapi.dto.Counters;
import com.example.vkapi.dto.Friend;
import com.example.vkapi.dto.Group;
import com.example.vkapi.dto.Likes;
import com.example.vkapi.dto.Post;
import com.example.vkapi.dto.Reposts;
import com.example.vkapi.dto.UserSearchResult;
import com.example.vkapi.statistics.FriendsStatistics;
import com.example.vkapi.statistics.GroupsStatistics;
import com.example.vkapi.statistics.PostsStatistics;
import com.example.vkapi.statistics.StatisticsService;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatisticsServiceTest {

  private final StatisticsService service = new StatisticsService();

  @Test
  void selectUserWithMostFriendsSkipsClosedProfiles() {
    List<UserSearchResult> users =
        List.of(user(1, false, 500), user(2, false, 700), user(3, true, 999), user(4, false, null));

    UserSearchResult best = service.selectUserWithMostFriends(users);

    assertEquals(2, best.id());
  }

  @Test
  void selectUserWithMostFriendsThrowsWhenNoOpenUsers() {
    List<UserSearchResult> users = List.of(user(1, true, 100));

    assertThrows(IllegalStateException.class, () -> service.selectUserWithMostFriends(users));
  }

  @Test
  void friendsStatisticsCalculatedCorrectly() {
    List<Friend> friends =
        List.of(
            friend(1, "Москва", false, 100),
            friend(2, "Москва", true, 50),
            friend(3, "Казань", false, 20),
            friend(4, null, false, null));

    FriendsStatistics stats = service.calculateFriendsStatistics(friends);

    assertEquals(4, stats.total());
    assertEquals(2, stats.topCities().size());
    assertEquals("Москва", stats.topCities().get(0).city());
    assertEquals(2, stats.topCities().get(0).count());
    assertEquals(50.0, stats.topCities().get(0).percent());
    assertEquals("Казань", stats.topCities().get(1).city());
    assertEquals(25.0, stats.topCities().get(1).percent());
    assertEquals(25.0, stats.closedProfilesPercent());
    assertEquals(60.0, stats.averageFriendsFirst50());
  }

  @Test
  void groupsStatisticsCalculatedCorrectly() {
    List<Group> groups =
        List.of(group(1, "Первая", 100), group(2, "Вторая", 50), group(3, "Третья", 250));

    GroupsStatistics stats = service.calculateGroupsStatistics(groups);

    assertEquals(3, stats.total());
    assertEquals("Третья", stats.top10Groups().get(0).name());
    assertEquals("Первая", stats.top10Groups().get(1).name());
    assertEquals(133.3, stats.averageSize());
    assertEquals("Вторая", stats.smallestGroup().name());
    assertEquals("Третья", stats.largestGroup().name());
  }

  @Test
  void groupsStatisticsHandlesEmptyList() {
    GroupsStatistics stats = service.calculateGroupsStatistics(List.of());

    assertEquals(0, stats.total());
    assertEquals(0.0, stats.averageSize());
    assertNull(stats.smallestGroup());
    assertNull(stats.largestGroup());
  }

  @Test
  void postsStatisticsCalculatedCorrectly() {
    List<Post> posts =
        List.of(
            post(1, "hello", "post", 10, 5, 3),
            post(2, "world!!", "copy", 1, 2, 0),
            post(3, "", "reply", 2, 0, 1));

    PostsStatistics stats = service.calculatePostsStatistics(posts);

    assertEquals(3, stats.total());
    assertEquals(8.0, stats.averageActivity());
    assertEquals(1, stats.top3Posts().get(0).id());
    assertEquals(18, stats.top3Posts().get(0).activity());
    assertEquals(4.0, stats.averageTextLength());
    assertEquals(1L, stats.postTypes().get("post"));
    assertEquals(1L, stats.postTypes().get("copy"));
    assertEquals(1L, stats.postTypes().get("reply"));
  }

  private UserSearchResult user(long id, boolean closed, Integer friendsCount) {
    Counters counters = friendsCount == null ? null : new Counters(friendsCount);
    return new UserSearchResult(id, "Имя" + id, "Фамилия" + id, null, closed, counters);
  }

  private Friend friend(long id, String city, boolean closed, Integer friendsCount) {
    City cityObject = city == null ? null : new City((int) id, city);
    Counters counters = friendsCount == null ? null : new Counters(friendsCount);
    return new Friend(id, "Имя" + id, "Фамилия" + id, cityObject, closed, counters);
  }

  private Group group(long id, String name, Integer membersCount) {
    return new Group(id, name, "group" + id, membersCount, 0);
  }

  private Post post(long id, String text, String postType, int likes, int reposts, int comments) {
    return new Post(
        id,
        1,
        text,
        postType,
        new Likes(likes),
        new Reposts(reposts),
        new Comments(comments),
        1700000000L);
  }
}
